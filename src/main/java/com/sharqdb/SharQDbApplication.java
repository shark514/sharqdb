package com.sharqdb;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * SharQDB — Quantum-accelerated database using real byte comparison (CMP) circuits.
 *
 * <p>Each table row gets its own quantum circuit that compares the search query bytes
 * against the row's bytes simultaneously. This is NOT Grover's algorithm — it's a
 * direct bitwise comparison executed on quantum hardware.</p>
 */
@SpringBootApplication
public class SharQDbApplication {

    public static void main(String[] args) {
        SpringApplication.run(SharQDbApplication.class, args);
    }
}
