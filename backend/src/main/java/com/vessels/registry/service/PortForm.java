package com.vessels.registry.service;

import com.vessels.registry.domain.Port;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class PortForm {

    @NotBlank(message = "Укажите название")
    @Size(max = 150, message = "Не длиннее 150 символов")
    private String name;

    @NotBlank(message = "Укажите страну")
    @Pattern(regexp = "[A-Za-z]{2}", message = "Код страны из 2 латинских букв, например RU")
    private String country;

    @Pattern(regexp = "[A-Za-z]{2}[A-Za-z0-9]{3}", message = "UN/LOCODE — 5 символов, например RULED")
    private String unlocode;

    public static PortForm from(Port port) {
        PortForm form = new PortForm();
        form.name = port.getName();
        form.country = port.getCountry();
        form.unlocode = port.getUnlocode();
        return form;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }

    public String getUnlocode() { return unlocode; }
    public void setUnlocode(String unlocode) { this.unlocode = unlocode; }
}
