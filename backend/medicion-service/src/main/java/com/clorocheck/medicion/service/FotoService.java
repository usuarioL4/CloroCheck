package com.clorocheck.medicion.service;

import com.clorocheck.medicion.dto.MedicionResponse;
import com.clorocheck.medicion.error.ApiException;
import com.clorocheck.medicion.model.Medicion;
import com.clorocheck.medicion.repository.MedicionRepository;
import com.clorocheck.medicion.security.CurrentUser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

@Service
public class FotoService {
    private final MedicionRepository repo;
    private final Path root;
    public FotoService(MedicionRepository repo, @Value("${app.photos.dir:./data/fotos}") String path) {
        this.repo = repo;
        this.root = Path.of(path).toAbsolutePath().normalize();
    }

    @Transactional
    public MedicionResponse guardar(Long id, MultipartFile archivo) {
        Medicion medicion = obtener(id);
        if (archivo == null || archivo.isEmpty() || archivo.getSize() > 5_000_000) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Imagen requerida (máximo 5 MB)");
        }
        try {
            byte[] bytes = archivo.getBytes();
            String tipo = detectar(bytes);
            Path directorio = root.resolve(CurrentUser.id().toString());
            Files.createDirectories(directorio);
            String nombre = UUID.randomUUID() + (tipo.equals("image/png") ? ".png" : ".jpg");
            Files.write(directorio.resolve(nombre), bytes);
            String anterior = medicion.getFotoArchivo();
            medicion.registrarFoto(nombre);
            repo.saveAndFlush(medicion);
            // No reportar fallo de subida si únicamente falla limpiar la fotografía anterior.
            if (anterior != null) {
                try { Files.deleteIfExists(directorio.resolve(anterior)); }
                catch (IOException ignored) { /* La limpieza del archivo anterior puede reintentarse. */ }
            }
            return MedicionResponse.de(medicion);
        } catch (IOException e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo almacenar la fotografía");
        }
    }

    @Transactional(readOnly = true)
    public FotoArchivo leer(Long id) {
        Medicion m = obtener(id);
        if (m.getFotoArchivo() == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Esta medición no tiene fotografía");
        }
        Path directorio = root.resolve(CurrentUser.id().toString());
        Path path = directorio.resolve(m.getFotoArchivo()).normalize();
        if (!path.startsWith(directorio)) throw new ApiException(HttpStatus.BAD_REQUEST, "Ruta inválida");
        try {
            byte[] contenido = Files.readAllBytes(path);
            MediaType tipo = path.toString().endsWith(".png") ? MediaType.IMAGE_PNG : MediaType.IMAGE_JPEG;
            return new FotoArchivo(contenido, tipo);
        } catch (IOException e) {
            throw new ApiException(HttpStatus.NOT_FOUND, "La fotografía no está disponible");
        }
    }

    private Medicion obtener(Long id) {
        return repo.findByIdAndUsuarioId(id, CurrentUser.id())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Medición no encontrada"));
    }

    /** Verificamos las firmas binarias, no solamente el Content-Type declarado por el usuario. */
    private String detectar(byte[] data) {
        boolean jpeg = data.length >= 3 && (data[0] & 255) == 0xff && (data[1] & 255) == 0xd8 && (data[2] & 255) == 0xff;
        boolean png = data.length >= 8 && (data[0] & 255) == 137 && data[1] == 80 && data[2] == 78 && data[3] == 71
                && data[4] == 13 && data[5] == 10 && data[6] == 26 && data[7] == 10;
        if (jpeg) return "image/jpeg";
        if (png) return "image/png";
        throw new ApiException(HttpStatus.BAD_REQUEST, "Solo se aceptan imágenes JPG o PNG");
    }

    public record FotoArchivo(byte[] contenido, MediaType tipo) {}
}
