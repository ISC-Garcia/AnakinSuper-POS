package com.minisuper.Super;

import com.minisuper.Super.model.Empleado;
import com.minisuper.Super.repository.EmpleadoRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@SpringBootApplication
@EnableScheduling
public class SuperApplication {

	public static void main(String[] args) {
		SpringApplication.run(SuperApplication.class, args);
	}

	
}