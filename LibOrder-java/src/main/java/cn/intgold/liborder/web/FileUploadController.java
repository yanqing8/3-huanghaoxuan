package cn.intgold.liborder.web;

import cn.intgold.liborder.config.AppProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/upload")
@RequiredArgsConstructor
public class FileUploadController {

    private final AppProperties appProperties;

    @PostMapping
    public Map<String, String> upload(@RequestParam("file") MultipartFile file,
                                       @RequestParam(value = "subdir", required = false) String subdir) throws IOException {
        if (file.isEmpty()) {
            return Map.of("error", "empty");
        }
        Path root = Path.of(appProperties.getFileUploadDir()).toAbsolutePath().normalize();
        Files.createDirectories(root);
        String ext = "";
        String original = file.getOriginalFilename();
        if (original != null && original.contains(".")) {
            ext = original.substring(original.lastIndexOf('.'));
        }
        String name = UUID.randomUUID().toString().replace("-", "") + ext;
        Path rel = subdir != null && !subdir.isBlank()
                ? root.resolve(subdir).resolve(name).normalize()
                : root.resolve(name);
        if (!rel.startsWith(root)) {
            return Map.of("error", "invalid path");
        }
        Files.createDirectories(rel.getParent());
        file.transferTo(rel.toFile());
        String url = appProperties.getPublicBaseUrl().replaceAll("/$", "") + "/uploads/" + name;
        if (subdir != null && !subdir.isBlank()) {
            url = appProperties.getPublicBaseUrl().replaceAll("/$", "") + "/uploads/" + subdir + "/" + name;
        }
        return Map.of("fileID", url, "url", url);
    }
}
