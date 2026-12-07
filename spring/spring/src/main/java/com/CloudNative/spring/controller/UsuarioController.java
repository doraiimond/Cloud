package com.CloudNative.spring.controller;

import com.CloudNative.spring.Model.Usuario;
import com.CloudNative.spring.Repository.UsuarioRepository;
import com.CloudNative.spring.Service.EventoService;
import com.CloudNative.spring.kafka.KafkaProducerService;
import com.CloudNative.spring.kafka.dto.KafkaEventDto;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/usuarios")
public class UsuarioController {

    private final UsuarioRepository usuarioRepository;
    private final EventoService eventoService;
    private final KafkaProducerService kafkaProducerService;

    public UsuarioController(
            UsuarioRepository usuarioRepository,
            EventoService eventoService,
            KafkaProducerService kafkaProducerService) {
        this.usuarioRepository = usuarioRepository;
        this.eventoService = eventoService;
        this.kafkaProducerService = kafkaProducerService;
    }

    @GetMapping
    public List<Usuario> getUsuarios(Authentication auth) {
        List<Usuario> usuarios = usuarioRepository.findAll();
        String operador = (auth != null && auth.getName() != null) ? auth.getName() : "operador-web";
        String detalle = "Operador: " + operador + " | Consulta de usuarios; resultados: " + usuarios.size();

        eventoService.registrarEvento("USUARIO_CONSULTADO", "Usuario", "CONSULTAR", detalle);
        kafkaProducerService.publishEvent(
                KafkaEventDto.of(null, "USUARIO_CONSULTADO", "Usuario", "CONSULTAR", detalle)
        );

        return usuarios;
    }

    @PostMapping
    public Usuario crearUsuario(@RequestBody Usuario usuario, Authentication auth) {
        Usuario creado = usuarioRepository.save(usuario);
        String operador = (auth != null && auth.getName() != null) ? auth.getName() : "operador-web";
        String detalle = "Operador: " + operador + " | Usuario creado con ID: " + creado.getId();

        eventoService.registrarEvento("USUARIO_CREADO", "Usuario", "CREAR", detalle);
        kafkaProducerService.publishEvent(
                KafkaEventDto.of(creado.getId(), "USUARIO_CREADO", "Usuario", "CREAR", detalle)
        );

        return creado;
    }
}