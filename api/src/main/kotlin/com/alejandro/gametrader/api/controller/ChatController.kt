package com.alejandro.gametrader.api.controller

import com.alejandro.gametrader.api.dto.ConversacionResponse
import com.alejandro.gametrader.api.dto.MensajeResponse
import com.alejandro.gametrader.api.dto.NuevaConversacionRequest
import com.alejandro.gametrader.api.dto.NuevoMensajeRequest
import com.alejandro.gametrader.api.security.UsuarioAutenticado
import com.alejandro.gametrader.api.service.ChatService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

// Chat entre usuarios. La app pide los mensajes nuevos cada pocos segundos mientras el chat está abierto
@RestController
@RequestMapping("/api/conversaciones")
class ChatController(private val chatService: ChatService) {

    @GetMapping
    fun conversaciones(@AuthenticationPrincipal usuario: UsuarioAutenticado): List<ConversacionResponse> =
        chatService.conversaciones(usuario.id)

    // Abre (o crea, si no existe) la conversación con otro usuario
    @PostMapping
    fun abrir(
        @AuthenticationPrincipal usuario: UsuarioAutenticado,
        @Valid @RequestBody peticion: NuevaConversacionRequest,
    ): ConversacionResponse = chatService.abrir(usuario.id, peticion.usuarioId!!)

    // desdeId: id del último mensaje que ya tiene la app, para recibir solo los nuevos
    @GetMapping("/{id}/mensajes")
    fun mensajes(
        @AuthenticationPrincipal usuario: UsuarioAutenticado,
        @PathVariable id: Long,
        @RequestParam(defaultValue = "0") desdeId: Long,
    ): List<MensajeResponse> = chatService.mensajes(usuario.id, id, desdeId)

    @PostMapping("/{id}/mensajes")
    @ResponseStatus(HttpStatus.CREATED)
    fun enviar(
        @AuthenticationPrincipal usuario: UsuarioAutenticado,
        @PathVariable id: Long,
        @Valid @RequestBody peticion: NuevoMensajeRequest,
    ): MensajeResponse = chatService.enviar(usuario.id, id, peticion.texto!!)
}
