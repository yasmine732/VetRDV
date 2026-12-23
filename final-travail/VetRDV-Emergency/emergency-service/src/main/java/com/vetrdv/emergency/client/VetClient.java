package com.vetrdv.emergency.client;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import java.util.List;
@FeignClient(name="vetservice")
public interface VetClient {
    @GetMapping("/vets/{id}") VetDto findVet(@PathVariable Long id);
    @GetMapping("/vets") List<VetDto> allVets();
    @GetMapping("/slots/vet/{vetId}") List<SlotDto> findSlots(@PathVariable Long vetId);
    @JsonIgnoreProperties(ignoreUnknown=true) record VetDto(Long id, Long userId, String nom) { }
    @JsonIgnoreProperties(ignoreUnknown=true) record SlotDto(Long id, String statut) { }
}
