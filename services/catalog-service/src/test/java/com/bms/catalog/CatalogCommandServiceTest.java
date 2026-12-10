package com.bms.catalog;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import java.time.LocalDate;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CatalogCommandServiceTest {
    @Test
    void publishingMovieWritesCommandAndOutboxEvent() throws Exception {
        MovieWriteRepository movies=mock(MovieWriteRepository.class);
        ShowWriteRepository shows=mock(ShowWriteRepository.class);
        CatalogOutboxRepository outbox=mock(CatalogOutboxRepository.class);
        when(movies.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));

        CatalogCommandService service=new CatalogCommandService(movies,shows,outbox,new ObjectMapper());
        CatalogCommandResponse response=service.publishMovie(new MovieCommand(
            "Interstellar","Space exploration","English",169,List.of("Sci-Fi"),"UA",
            "https://cdn.example/poster.jpg", LocalDate.of(2026,12,1)));

        assertNotNull(response.id());
        assertEquals("PUBLISHED",response.status());
        ArgumentCaptor<CatalogOutboxEvent> event=ArgumentCaptor.forClass(CatalogOutboxEvent.class);
        verify(outbox).save(event.capture());
        assertNotNull(event.getValue());
    }
}
