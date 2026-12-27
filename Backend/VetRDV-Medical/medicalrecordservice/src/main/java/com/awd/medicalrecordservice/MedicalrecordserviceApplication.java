package com.awd.medicalrecordservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients
public class MedicalrecordserviceApplication {

    public static void main(String[] args) {
        SpringApplication.run(MedicalrecordserviceApplication.class, args);
    }

}
