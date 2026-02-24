package com.portfolio.enterpriserag;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class EnterpriseRagApplication {

    public static void main(String[] args) {
        System.setProperty("java.util.Arrays.useLegacyMergeSort", "true");

        SpringApplication.run(EnterpriseRagApplication.class, args);
    }

}
