package com.orquidea.api.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.orquidea.api.model.ConservationStatus;
import com.orquidea.api.model.Kingdom;
import com.orquidea.api.model.TaxonCategory;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
// Jackson deja al final las propiedades renombradas; así "class" queda en su lugar de la jerarquía
@JsonPropertyOrder({"id", "categoria", "scientificNameID", "scientificName", "vernacularName", "kingdom", "phylum", "class"})
@Schema(description = "Ficha taxonómica publicada")
public class TaxonDto {

    @Schema(description = "Identificador de la ficha", example = "5b0c7f0e-2f5d-4a8e-9a57-0c7d3c1b6e21")
    private UUID id;

    @Schema(description = "Listado en el que se publica la ficha", example = "AVE")
    private TaxonCategory categoria;

    @Schema(description = "Identificador global de la especie en un catálogo internacional como Catalogue of Life o "
            + "GBIF (DwC: scientificNameID); null si no se ha registrado", example = "https://www.gbif.org/species/2488361")
    private String scientificNameID;

    @Schema(description = "Nombre científico completo (DwC: scientificName)", example = "Thraupis episcopus")
    private String scientificName;

    @Schema(description = "Nombre común (DwC: vernacularName); null si no se ha registrado", example = "Azulejo")
    private String vernacularName;

    @Schema(description = "Reino (DwC: kingdom); null si no se ha registrado", example = "ANIMALIA",
            allowableValues = {"ANIMALIA", "PLANTAE", "FUNGI"})
    private Kingdom kingdom;

    @Schema(description = "Filo o división (DwC: phylum); null si no se ha registrado", example = "Chordata")
    private String phylum;

    /** DwC: class, palabra reservada en Java. */
    @JsonProperty("class")
    @Schema(description = "Clase (DwC: class); null si no se ha registrado", example = "Aves")
    private String taxonClass;

    @Schema(description = "Orden (DwC: order); null si no se ha registrado", example = "Passeriformes")
    private String order;

    @Schema(description = "Familia (DwC: family); null si no se ha registrado", example = "Thraupidae")
    private String family;

    @Schema(description = "Género (DwC: genus); null si no se ha registrado", example = "Thraupis")
    private String genus;

    @Schema(description = "Epíteto específico (DwC: specificEpithet); null si no se ha registrado", example = "episcopus")
    private String specificEpithet;

    @Schema(description = "Epíteto de la subespecie o variedad (DwC: infraspecificEpithet); null si no aplica",
            example = "cana")
    private String infraspecificEpithet;

    @Schema(description = "Alimentación de la especie", example = "Frutos, néctar e insectos pequeños")
    private String alimentacion;

    @Schema(description = "Rol ecológico de la especie en el humedal", example = "Dispersor de semillas")
    private String rolEnHumedal;

    @Schema(description = "Categoría UICN", example = "LC")
    private ConservationStatus estadoConservacion;

    @Schema(description = "URL pública de la foto principal; igual a fotos[0].url",
            example = "http://localhost:9000/orquidea/fichas/5b0c7f0e.jpg")
    private String urlFoto;

    @Schema(description = "URL pública de la miniatura de la foto principal, para los listados; igual a fotos[0].urlMiniatura",
            example = "http://localhost:9000/orquidea/fichas/miniaturas/5b0c7f0e.jpg")
    private String urlMiniatura;

    @Schema(description = "Fotos de la ficha en orden de carga; la primera es la principal")
    private List<TaxonPhotoDto> fotos;

    @Schema(description = "Fecha de creación", example = "2026-09-28T15:30:00Z")
    private Instant fechaCreacion;

    @Schema(description = "Fecha de la última modificación", example = "2026-09-28T15:30:00Z")
    private Instant fechaActualizacion;
}
