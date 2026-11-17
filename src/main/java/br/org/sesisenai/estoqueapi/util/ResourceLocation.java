package br.org.sesisenai.estoqueapi.util;

import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

// Monta o cabeçalho Location das respostas 201: a URL do recurso recém-criado.
// Ex.: POST /api/v1/products -> Location: http://host/api/v1/products/42
public final class ResourceLocation {

    private ResourceLocation() {
    }

    public static URI of(Long id) {
        return ServletUriComponentsBuilder.fromCurrentRequestUri()
                .path("/{id}")
                .buildAndExpand(id)
                .toUri();
    }
}
