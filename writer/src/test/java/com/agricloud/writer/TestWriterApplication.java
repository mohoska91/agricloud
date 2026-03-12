package com.agricloud.writer;

import org.springframework.boot.SpringApplication;

public class TestWriterApplication {

    public static void main(String[] args) {
        SpringApplication.from(WriterApplication::main).with(TestcontainersConfiguration.class).run(args);
    }

}
