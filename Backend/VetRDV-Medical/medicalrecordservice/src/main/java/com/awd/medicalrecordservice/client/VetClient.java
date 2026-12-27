package com.awd.medicalrecordservice.client;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
@FeignClient(name="vetservice")
public interface VetClient { @GetMapping("/vets/{id}") VetDto find(@PathVariable Long id); record VetDto(Long id,Long userId,String nom){} }
