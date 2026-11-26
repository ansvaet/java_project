package com.vessels.registry.service;

import com.vessels.registry.domain.Company;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class CompanyForm {

    @NotBlank(message = "Укажите название")
    @Size(max = 200, message = "Не длиннее 200 символов")
    private String name;

    @Pattern(regexp = "[A-Za-z]{2}", message = "Код страны из 2 латинских букв, например RU")
    private String country;

    @Email(message = "Неверный адрес почты")
    @Size(max = 254, message = "Не длиннее 254 символов")
    private String email;

    @Pattern(regexp = "[+0-9 ()-]{5,30}", message = "Только цифры, пробелы, + ( ) -, от 5 до 30 символов")
    private String phone;

    public static CompanyForm from(Company company) {
        CompanyForm form = new CompanyForm();
        form.name = company.getName();
        form.country = company.getCountry();
        form.email = company.getEmail();
        form.phone = company.getPhone();
        return form;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
}
