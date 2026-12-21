package com.entreestantes.catalogo.servicio;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Optional;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

import com.entreestantes.catalogo.entidad.FotoEjemplar;
import com.entreestantes.catalogo.repositorio.EjemplarRepositorio;
import com.entreestantes.catalogo.repositorio.FotoEjemplarRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FotoEjemplarServicio {
    private static final int MAX_BYTES = 2 * 1024 * 1024;
    private static final long MAX_PIXELES = 16_000_000;
    private final FotoEjemplarRepositorio fotos;
    private final EjemplarRepositorio ejemplares;

    public FotoEjemplarServicio(FotoEjemplarRepositorio fotos, EjemplarRepositorio ejemplares) {
        this.fotos = fotos;
        this.ejemplares = ejemplares;
    }

    @Transactional
    public boolean guardar(long id, byte[] contenido) {
        String tipo = validar(contenido);
        if (ejemplares.buscarParaActualizar(id).isEmpty()) return false;
        FotoEjemplar foto = fotos.findById(id).orElseGet(() -> new FotoEjemplar(id, tipo, contenido));
        foto.actualizar(tipo, contenido);
        fotos.save(foto);
        return true;
    }

    @Transactional(readOnly = true)
    public Optional<FotoEjemplar> obtener(long id) { return fotos.findById(id); }

    private String validar(byte[] contenido) {
        if (contenido.length == 0 || contenido.length > MAX_BYTES) throw new IllegalArgumentException("La imagen debe pesar hasta 2 MB.");
        try (ImageInputStream entrada = ImageIO.createImageInputStream(new ByteArrayInputStream(contenido))) {
            var lectores = ImageIO.getImageReaders(entrada);
            if (!lectores.hasNext()) throw new IllegalArgumentException("La imagen debe ser JPEG o PNG válida.");
            ImageReader lector = lectores.next();
            try {
                lector.setInput(entrada, true, true);
                String formato = lector.getFormatName();
                String tipo = formato.equalsIgnoreCase("png") ? "image/png" : formato.equalsIgnoreCase("jpeg") ? "image/jpeg" : null;
                int ancho = lector.getWidth(0), alto = lector.getHeight(0);
                if (tipo == null || ancho < 1 || alto < 1 || (long) ancho * alto > MAX_PIXELES || lector.read(0) == null)
                    throw new IllegalArgumentException("La imagen debe ser JPEG o PNG válida de hasta 16 megapíxeles.");
                return tipo;
            } finally { lector.dispose(); }
        } catch (IOException ex) {
            throw new IllegalArgumentException("No se pudo leer la imagen.", ex);
        }
    }
}
