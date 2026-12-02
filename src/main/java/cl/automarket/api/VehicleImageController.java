package cl.automarket.api;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

@RestController
@RequestMapping("/api/v1/imagenes")
public class VehicleImageController {
    private final Path directory;

    public VehicleImageController(@Value("${app.upload.dir:./uploads}") String uploadDirectory) throws IOException {
        directory = Paths.get(uploadDirectory).toAbsolutePath().normalize();
        Files.createDirectories(directory);
    }

    public record ImageResult(String url) {}

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @SecurityRequirement(name = "bearerAuth")
    public ImageResult upload(@RequestParam("archivo") MultipartFile archivo) throws IOException {
        if (archivo.isEmpty() || archivo.getSize() > 5 * 1024 * 1024L) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Imagen vacía o superior a 5 MB");
        }
        byte[] bytes = archivo.getBytes();
        String ext;
        if (bytes.length > 3 && (bytes[0] & 0xff) == 0xff && (bytes[1] & 0xff) == 0xd8 && (bytes[2] & 0xff) == 0xff) ext = "jpg";
        else if (bytes.length > 8 && (bytes[0] & 0xff) == 0x89 && bytes[1] == 'P' && bytes[2] == 'N' && bytes[3] == 'G'
            && bytes[4] == 13 && bytes[5] == 10 && bytes[6] == 26 && bytes[7] == 10) ext = "png";
        else if (bytes.length > 12 && new String(bytes, 0, 4, java.nio.charset.StandardCharsets.US_ASCII).equals("RIFF")
            && new String(bytes, 8, 4, java.nio.charset.StandardCharsets.US_ASCII).equals("WEBP")) ext = "webp";
        else throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Solo JPG, PNG o WebP");
        String filename = UUID.randomUUID() + "." + ext;
        Files.write(directory.resolve(filename), bytes, StandardOpenOption.CREATE_NEW);
        return new ImageResult("/api/v1/imagenes/" + filename);
    }

    @GetMapping("/{name}")
    public ResponseEntity<FileSystemResource> image(@PathVariable String name) {
        if (!name.matches("[0-9a-f-]{36}\\.(jpg|png|webp)")) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        Path file = directory.resolve(name);
        if (!Files.isRegularFile(file)) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        String type = name.endsWith(".png") ? "image/png" : name.endsWith(".webp") ? "image/webp" : "image/jpeg";
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(type)).cacheControl(CacheControl.maxAge(java.time.Duration.ofDays(7)))
                .header("X-Content-Type-Options", "nosniff").body(new FileSystemResource(file));
    }
}
