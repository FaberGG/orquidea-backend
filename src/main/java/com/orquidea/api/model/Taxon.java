package com.orquidea.api.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.BatchSize;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Ficha de una especie del humedal. Los campos taxonómicos corresponden a términos Darwin Core (DwC) y, salvo
 * scientificName, son opcionales; categoria, alimentacion, rolEnHumedal y estadoConservacion no tienen término DwC
 * y se nombran en español.
 */
@Entity
@Table(name = "fichas_taxonomicas")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Taxon {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TaxonCategory categoria;

    /**
     * DwC: scientificNameID. Identificador global de la especie en un catálogo internacional (Catalogue of Life,
     * GBIF). Opcional.
     */
    @Column(name = "id_nombre_cientifico", length = 300)
    private String scientificNameID;

    /** DwC: scientificName. Único sin distinguir mayúsculas; el único campo taxonómico obligatorio. */
    @Column(name = "nombre_cientifico", nullable = false, length = 200)
    private String scientificName;

    /** DwC: vernacularName */
    @Column(name = "nombre_comun", length = 150)
    private String vernacularName;

    /** DwC: kingdom. Nunca DESCONOCIDO, que solo aplica a los reportes ciudadanos. */
    @Enumerated(EnumType.STRING)
    @Column(name = "reino", length = 20)
    private Kingdom kingdom;

    /** DwC: phylum */
    @Column(name = "filo", length = 100)
    private String phylum;

    /** DwC: class. Se llama taxonClass porque class es palabra reservada en Java. */
    @Column(name = "clase", length = 100)
    private String taxonClass;

    /** DwC: order */
    @Column(name = "orden", length = 100)
    private String order;

    /** DwC: family */
    @Column(name = "familia", length = 100)
    private String family;

    /** DwC: genus */
    @Column(name = "genero", length = 100)
    private String genus;

    /** DwC: specificEpithet */
    @Column(name = "epiteto_especifico", length = 100)
    private String specificEpithet;

    /** DwC: infraspecificEpithet. Solo para subespecies o variedades. */
    @Column(name = "epiteto_infraespecifico", length = 100)
    private String infraspecificEpithet;

    @Column(nullable = false, length = 2000)
    private String alimentacion;

    @Column(name = "rol_en_humedal", nullable = false, length = 2000)
    private String rolEnHumedal;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_conservacion", nullable = false, length = 2)
    private ConservationStatus estadoConservacion;

    /**
     * En orden de carga; la primera es la foto principal del listado. Siempre hay al menos una. En los listados se
     * cargan las fotos de hasta 50 fichas por consulta, en vez de una consulta por ficha.
     */
    @Builder.Default
    @OneToMany(mappedBy = "ficha", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("posicion ASC")
    @BatchSize(size = 50)
    private List<TaxonPhoto> fotos = new ArrayList<>();

    @Column(name = "fecha_creacion", nullable = false, updatable = false)
    private Instant fechaCreacion;

    @Column(name = "fecha_actualizacion", nullable = false)
    private Instant fechaActualizacion;

    @PrePersist
    void alCrear() {
        Instant ahora = ahora();
        fechaCreacion = ahora;
        fechaActualizacion = ahora;
    }

    @PreUpdate
    void alActualizar() {
        fechaActualizacion = ahora();
    }

    /** PostgreSQL guarda microsegundos; así la respuesta coincide con lo que devolverá una consulta posterior. */
    private static Instant ahora() {
        return Instant.now().truncatedTo(ChronoUnit.MICROS);
    }
}
