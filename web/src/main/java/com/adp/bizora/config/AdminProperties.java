package com.adp.bizora.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** The first administrator, created at startup while there is none. */
@ConfigurationProperties("bizora.admin")
public record AdminProperties(String username, String password) {
}
