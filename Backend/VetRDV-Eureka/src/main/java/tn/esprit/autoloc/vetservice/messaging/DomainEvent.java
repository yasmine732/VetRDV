package com.vetrdv.contracts.messaging;

/**
 * Evenement metier commun publie sur l'exchange vetrdv.events.
 * source = USER | ANIMAL | VET | MEDICAL, eventType = CREATED | UPDATED | DELETED,
 * userId = compte qui doit recevoir la notification.
 * Meme classe (meme package) cote producteur et cote Notification Service.
 */
public record DomainEvent(String source, String eventType, Long entityId, Long userId, String message) { }
