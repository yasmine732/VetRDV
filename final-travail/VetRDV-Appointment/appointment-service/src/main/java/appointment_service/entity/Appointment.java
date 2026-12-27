package appointment_service.entity;

import appointment_service.enums.Statut;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.Field.Write;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/** Rendez-vous conservé dans MongoDB. Les identifiants des autres services restent des Long. */
@Document(collection = "appointments")
public class Appointment {

    @Id
    private Long id;
    @Version
    private Long version;
    private Long ownerId;
    private Long animalId;
    private Long vetId;
    private Long slotId;
    /** Date et heure choisies par le propriétaire (horaires fixes, tranches de 30 min). */
    private java.time.LocalDateTime dateHeure;
    private String motif;
    private Statut statut;

    /** Unique seulement quand réservé; null après annulation (index sparse). */
    @Field(write = Write.NON_NULL)
    @Indexed(name = "uq_appointment_reserved_slot", unique = true, sparse = true)
    private Long reservedSlotId;

    /** "vetId|dateHeure" tant que le rendez-vous est actif : empêche deux réservations à la même heure. */
    @Field(write = Write.NON_NULL)
    @Indexed(name = "uq_appointment_vet_time", unique = true, sparse = true)
    private String reservedTimeKey;

    public Appointment() { }
    public java.time.LocalDateTime getDateHeure() { return dateHeure; }
    public void setDateHeure(java.time.LocalDateTime dateHeure) { this.dateHeure = dateHeure; }
    public String getReservedTimeKey() { return reservedTimeKey; }
    public void setReservedTimeKey(String reservedTimeKey) { this.reservedTimeKey = reservedTimeKey; }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getVersion() { return version; }
    public Long getOwnerId() { return ownerId; }
    public void setOwnerId(Long ownerId) { this.ownerId = ownerId; }
    public Long getAnimalId() { return animalId; }
    public void setAnimalId(Long animalId) { this.animalId = animalId; }
    public Long getVetId() { return vetId; }
    public void setVetId(Long vetId) { this.vetId = vetId; }
    public Long getSlotId() { return slotId; }
    public void setSlotId(Long slotId) { this.slotId = slotId; }
    public String getMotif() { return motif; }
    public void setMotif(String motif) { this.motif = motif; }
    public Statut getStatut() { return statut; }
    public void setStatut(Statut statut) { this.statut = statut; }
    public Long getReservedSlotId() { return reservedSlotId; }
    public void setReservedSlotId(Long reservedSlotId) { this.reservedSlotId = reservedSlotId; }
}
