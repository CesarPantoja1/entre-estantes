package com.entreestantes.catalogo.controlador;

import java.io.IOException;
import com.entreestantes.catalogo.servicio.FotoEjemplarServicio;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/gestion/ejemplares")
class FotoEjemplarControlador {
    private final FotoEjemplarServicio fotos;
    FotoEjemplarControlador(FotoEjemplarServicio fotos) { this.fotos = fotos; }

    @PutMapping(value = "/{id}/foto", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    ResponseEntity<Void> guardar(@PathVariable long id, @RequestPart("archivo") MultipartFile archivo) throws IOException {
        if (archivo.getSize() > 2 * 1024 * 1024) throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "La imagen supera 2 MB.");
        try {
            if (!fotos.guardar(id, archivo.getBytes())) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Ejemplar no encontrado.");
            return ResponseEntity.noContent().build();
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage(), ex);
        }
    }

    @GetMapping("/{id}/foto")
    ResponseEntity<byte[]> obtener(@PathVariable long id) {
        var foto = fotos.obtener(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Foto no encontrada."));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .contentType(MediaType.parseMediaType(foto.getTipo())).body(foto.getContenido());
    }
}
