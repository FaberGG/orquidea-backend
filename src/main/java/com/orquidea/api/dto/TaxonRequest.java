package com.orquidea.api.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.orquidea.api.model.ConservationStatus;
import com.orquidea.api.model.Kingdom;
import com.orquidea.api.model.TaxonCategory;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.BindParam;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * Formulario multipart para crear (HU-7) o editar (HU-8) una ficha: un campo de texto por atributo más el campo
 * "fotos", repetido por archivo, al crear. Entre los campos taxonómicos (Darwin Core) solo scientificName es
 * obligatorio; también lo son categoria, alimentacion, rolEnHumedal y estadoConservacion. Al editar se reemplazan
 * todos los datos, así que un campo opcional que no se envía queda vacío, y las fotos se ignoran porque tienen sus
 * propios endpoints.
 * <p>
 * Es un record para que Spring lo arme por su constructor: así el campo de formulario "class" (DwC: class), que no
 * puede enlazarse por setter porque class es palabra reservada en Java, llega a taxonClass con @BindParam.
 */
@Schema(description = "Datos para crear o editar una ficha taxonómica")
public record TaxonRequest(

        @NotNull(message = MENSAJE_OBLIGATORIOS)
        @Schema(description = "Listado en el que se publica la ficha", example = "AVE")
        TaxonCategory categoria,

        @Size(max = 300, message = "El identificador global del nombre científico no puede superar {max} caracteres.")
        @Schema(description = "Opcional. Identificador global de la especie en un catálogo internacional como "
                + "Catalogue of Life o GBIF (DwC: scientificNameID)",
                example = "https://www.gbif.org/species/2488361")
        String scientificNameID,

        @NotBlank(message = MENSAJE_OBLIGATORIOS)
        @Size(max = 200, message = "El nombre científico no puede superar {max} caracteres.")
        @Schema(description = "Nombre científico completo (DwC: scientificName); único en la plataforma",
                example = "Thraupis episcopus")
        String scientificName,

        @Size(max = 150, message = "El nombre común no puede superar {max} caracteres.")
        @Schema(description = "Opcional. Nombre común usado en la región (DwC: vernacularName)", example = "Azulejo")
        String vernacularName,

        @Schema(description = "Opcional. Reino (DwC: kingdom)", example = "ANIMALIA",
                allowableValues = {"ANIMALIA", "PLANTAE", "FUNGI"})
        Kingdom kingdom,

        @Size(max = 100, message = "El filo no puede superar {max} caracteres.")
        @Schema(description = "Opcional. Filo o división (DwC: phylum)", example = "Chordata")
        String phylum,

        @BindParam("class")
        @JsonProperty("class")
        @Size(max = 100, message = "La clase no puede superar {max} caracteres.")
        @Schema(description = "Opcional. Clase (DwC: class)", example = "Aves")
        String taxonClass,

        @Size(max = 100, message = "El orden no puede superar {max} caracteres.")
        @Schema(description = "Opcional. Orden (DwC: order)", example = "Passeriformes")
        String order,

        @Size(max = 100, message = "La familia no puede superar {max} caracteres.")
        @Schema(description = "Opcional. Familia (DwC: family)", example = "Thraupidae")
        String family,

        @Size(max = 100, message = "El género no puede superar {max} caracteres.")
        @Schema(description = "Opcional. Género (DwC: genus)", example = "Thraupis")
        String genus,

        @Size(max = 100, message = "El epíteto específico no puede superar {max} caracteres.")
        @Schema(description = "Opcional. Segunda parte del nombre científico (DwC: specificEpithet)",
                example = "episcopus")
        String specificEpithet,

        @Size(max = 100, message = "El epíteto infraespecífico no puede superar {max} caracteres.")
        @Schema(description = "Opcional. Epíteto de la subespecie o variedad (DwC: infraspecificEpithet)",
                example = "cana")
        String infraspecificEpithet,

        @NotBlank(message = MENSAJE_OBLIGATORIOS)
        @Size(max = 2000, message = "La alimentación no puede superar {max} caracteres.")
        @Schema(description = "Alimentación de la especie", example = "Frutos, néctar e insectos pequeños")
        String alimentacion,

        @NotBlank(message = MENSAJE_OBLIGATORIOS)
        @Size(max = 2000, message = "El rol en el humedal no puede superar {max} caracteres.")
        @Schema(description = "Rol ecológico de la especie en el humedal", example = "Dispersor de semillas")
        String rolEnHumedal,

        @NotNull(message = MENSAJE_OBLIGATORIOS)
        @Schema(description = "Categoría UICN", example = "LC")
        ConservationStatus estadoConservacion,

        @ArraySchema(arraySchema = @Schema(description = "Fotos de la especie al crear: de 1 a 10, jpg o png, máximo "
                + "10 MB cada una; la primera es la principal. Al editar se ignoran"),
                schema = @Schema(type = "string", format = "binary"))
        List<MultipartFile> fotos) {

    public static final String MENSAJE_OBLIGATORIOS = "Debes completar todos los campos obligatorios.";

    /** Los navegadores envían vacíos los campos sin llenar: un opcional vacío o con solo espacios no se guarda. */
    public TaxonRequest {
        scientificNameID = opcional(scientificNameID);
        vernacularName = opcional(vernacularName);
        phylum = opcional(phylum);
        taxonClass = opcional(taxonClass);
        order = opcional(order);
        family = opcional(family);
        genus = opcional(genus);
        specificEpithet = opcional(specificEpithet);
        infraspecificEpithet = opcional(infraspecificEpithet);
    }

    private static String opcional(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }
}
