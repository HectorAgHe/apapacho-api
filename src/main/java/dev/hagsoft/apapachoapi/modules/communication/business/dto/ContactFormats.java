package dev.hagsoft.apapachoapi.modules.communication.business.dto;

/** Formatos compartidos por las peticiones de crear y editar. */
final class ContactFormats {

    static final String PHONE = "\\+[1-9]\\d{7,14}";
    static final String PHONE_MESSAGE = "debe tener formato internacional, ej. +525512345678";

    /** Solo enlaces de Meet: la tablet los abre directo y no debe poder llevar a otro sitio. */
    static final String MEET_URL = "https://meet\\.google\\.com/[A-Za-z0-9/_-]+";
    static final String MEET_URL_MESSAGE = "debe ser un enlace https://meet.google.com/...";

    private ContactFormats() {
    }
}
