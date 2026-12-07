package ru.biosignal.api;
import java.nio.file.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@SpringBootTest
@AutoConfigureMockMvc
class SignalControllerTest {
    @Autowired MockMvc mvc;
    @Test void analyzesUploadedFile() throws Exception {
        var file=new MockMultipartFile("file","raw_signal.txt","text/plain",Files.readAllBytes(Path.of("test_data/raw_signal.txt")));
        mvc.perform(multipart("/analyze").file(file).param("fs","250"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("success"))
            .andExpect(jsonPath("$.calculated_features.noise_percentage").value(3.0))
            .andExpect(jsonPath("$.detected_events.length()").value(75));
    }
    @Test void rejectsBadFile() throws Exception {
        var file=new MockMultipartFile("file","raw_signal.exe","text/plain",new byte[]{1});
        mvc.perform(multipart("/analyze").file(file)).andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value("error"));
    }
}
