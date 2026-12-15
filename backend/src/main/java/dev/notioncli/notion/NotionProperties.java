package dev.notioncli.notion;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("notion")
public record NotionProperties(String token, String baseUrl, String version) {
}
