package com.experiements.transaction_experiments;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class TransactionExperimentsApplication {

	public static void main(String[] args) {
		SpringApplication.run(TransactionExperimentsApplication.class, args);
	}

}
