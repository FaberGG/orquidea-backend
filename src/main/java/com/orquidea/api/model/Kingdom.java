package com.orquidea.api.model;

/**
 * Reino (Darwin Core: kingdom) del organismo avistado y de la ficha taxonómica. DESCONOCIDO cubre el caso en que el
 * ciudadano no lo identifica (HU-18, escenario 3) y solo aplica a los reportes: una ficha no lo acepta.
 */
public enum Kingdom {
    ANIMALIA,
    PLANTAE,
    FUNGI,
    DESCONOCIDO
}
