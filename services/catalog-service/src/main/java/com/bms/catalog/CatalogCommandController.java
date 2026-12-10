package com.bms.catalog;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/catalog")
public class CatalogCommandController {
    private final CatalogCommandService commands;
    public CatalogCommandController(CatalogCommandService commands) { this.commands=commands; }

    @PostMapping("/movies")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public CatalogCommandResponse publishMovie(@Valid @RequestBody MovieCommand command) {
        return commands.publishMovie(command);
    }

    @PostMapping("/shows")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public CatalogCommandResponse publishShow(@Valid @RequestBody ShowCommand command) {
        return commands.publishShow(command);
    }
}
