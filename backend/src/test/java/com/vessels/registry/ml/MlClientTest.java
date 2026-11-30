package com.vessels.registry.ml;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class MlClientTest {

    private static final byte[] IMAGE = {1, 2, 3};

    @Test
    void parsesPrediction() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://ml");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("http://ml/predict"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().contentTypeCompatibleWith(MediaType.MULTIPART_FORM_DATA))
                .andRespond(withSuccess("""
                        {"code": "TANKER", "confidence": 0.9812,
                         "top": [{"code": "TANKER", "confidence": 0.9812}, {"code": "CARGO", "confidence": 0.0151}]}
                        """, MediaType.APPLICATION_JSON));

        Optional<MlClient.Prediction> result = new MlClient(builder).predict(IMAGE, "a.jpg", "image/jpeg");

        assertEquals("TANKER", result.orElseThrow().code());
        assertEquals(new BigDecimal("0.9812"), result.orElseThrow().confidence());
        assertEquals(2, result.orElseThrow().top().size());
        server.verify();
    }

    @Test
    void parsesImoResultAndIgnoresExtraFields() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://ml");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("http://ml/imo"))
                .andRespond(withSuccess("""
                        {"imo": "9074729",
                         "candidates": [{"imo": "9074729", "confidence": 0.91, "with_prefix": true, "source": "IMO 9074729"}],
                         "lines": [{"text": "IMO 9074729", "confidence": 0.91}]}
                        """, MediaType.APPLICATION_JSON));

        MlClient.ImoResult result = new MlClient(builder).recognizeImo(IMAGE, "a.jpg", "image/jpeg").orElseThrow();

        assertEquals("9074729", result.imo());
        assertTrue(result.candidates().getFirst().withPrefix());
    }

    @Test
    void noImoOnPhotoIsNotAnError() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://ml");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("http://ml/imo"))
                .andRespond(withSuccess("{\"imo\": null, \"candidates\": [], \"lines\": []}", MediaType.APPLICATION_JSON));

        MlClient.ImoResult result = new MlClient(builder).recognizeImo(IMAGE, "a.jpg", "image/jpeg").orElseThrow();

        assertEquals(null, result.imo());
    }

    @Test
    void serverErrorGivesEmptyResult() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://ml");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("http://ml/predict")).andRespond(withServerError());

        assertTrue(new MlClient(builder).predict(IMAGE, "a.jpg", "image/jpeg").isEmpty());
    }

    @Test
    void stoppedServiceGivesEmptyResult() {
        assertTrue(new MlClient("http://localhost:1").predict(IMAGE, "a.jpg", "image/jpeg").isEmpty());
    }
}
