/**
 * Módulos de negocio de la API (monolito modular).
 *
 * <p>Cada módulo es un paquete con sus propias capas:</p>
 * <ul>
 *   <li>{@code presentation}: controllers HTTP.</li>
 *   <li>{@code business}: servicios, DTOs, mappers y eventos.</li>
 *   <li>{@code data}: entidades JPA y repositories.</li>
 *   <li>{@code integration}: implementaciones de servicios externos (FCM, Twilio...), si aplica.</li>
 * </ul>
 *
 * <p>Un módulo solo usa a otro a través de su servicio en {@code business}; nunca importa su {@code data}.</p>
 */
package dev.hagsoft.apapachoapi.modules;
