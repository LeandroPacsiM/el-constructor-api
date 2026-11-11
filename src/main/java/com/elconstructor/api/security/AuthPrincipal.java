package com.elconstructor.api.security;

// Datos del usuario logueado que viajan dentro del JWT.
// Los controladores lo usan para saber quién pide (p. ej. validar userId).
public record AuthPrincipal(Long id, String documento, String rol) {
}
