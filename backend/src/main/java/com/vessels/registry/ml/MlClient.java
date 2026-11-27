package com.vessels.registry.ml;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class MlClient {

    private static final Logger log = LoggerFactory.getLogger(MlClient.class);

    private final RestClient rest;

    @Autowired
    public MlClient(@Value("${app.ml.url}") String baseUrl) {
        this(RestClient.builder().baseUrl(baseUrl).requestFactory(timeouts()));
    }

    MlClient(RestClient.Builder builder) {
        this.rest = builder.build();
    }

    public record ClassScore(String code, BigDecimal confidence) {
    }

    public record Prediction(String code, BigDecimal confidence, List<ClassScore> top) {
    }

    public Optional<Prediction> predict(byte[] image, String filename, String contentType) {
        HttpHeaders partHeaders = new HttpHeaders();
        partHeaders.setContentType(MediaType.parseMediaType(contentType));
        partHeaders.setContentDisposition(ContentDisposition.formData().name("file").filename(filename).build());
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", new HttpEntity<>(image, partHeaders));
        try {
            Prediction prediction = rest.post()
                    .uri("/predict")
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(body)
                    .retrieve()
                    .body(Prediction.class);
            return Optional.ofNullable(prediction);
        } catch (RestClientException e) {
            log.warn("ML-сервис не ответил: {}", e.getMessage());
            return Optional.empty();
        }
    }

    private static SimpleClientHttpRequestFactory timeouts() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(2));
        factory.setReadTimeout(Duration.ofSeconds(15));
        return factory;
    }
}
