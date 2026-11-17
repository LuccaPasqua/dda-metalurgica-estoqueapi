package br.org.sesisenai.estoqueapi.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.web.config.EnableSpringDataWebSupport;

import static org.springframework.data.web.config.EnableSpringDataWebSupport.PageSerializationMode.VIA_DTO;

// Páginas (Page<T>) saem num formato estável para o frontend:
// { "content": [...], "page": { "size", "number", "totalElements", "totalPages" } }
@Configuration
@EnableSpringDataWebSupport(pageSerializationMode = VIA_DTO)
public class WebConfig {
}
