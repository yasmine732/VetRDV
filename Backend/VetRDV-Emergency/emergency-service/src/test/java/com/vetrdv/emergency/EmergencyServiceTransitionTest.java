package com.vetrdv.emergency;

import com.vetrdv.emergency.entity.Emergency;
import com.vetrdv.emergency.model.EmergencyStatus;
import com.vetrdv.emergency.repository.EmergencyRepository;
import com.vetrdv.emergency.service.EmergencyService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.web.server.ResponseStatusException;
import java.lang.reflect.Proxy;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

class EmergencyServiceTransitionTest {
    private EmergencyRepository repository;
    private EmergencyService service;
    private Emergency emergency;
    private AtomicInteger saves;

    @BeforeEach void setUp(){
        saves=new AtomicInteger();emergency=new Emergency();emergency.setOwnerId(1L);emergency.setAnimalId(2L);
        emergency.setDescription("test");emergency.setStatus(EmergencyStatus.PENDING);
        repository=(EmergencyRepository)Proxy.newProxyInstance(EmergencyRepository.class.getClassLoader(),new Class[]{EmergencyRepository.class},(proxy,method,args)->{
            if(method.getName().equals("findById"))return Optional.of(emergency);
            if(method.getName().equals("save")){saves.incrementAndGet();return args[0];}
            if(method.getName().equals("toString"))return "in-memory emergency repository";
            return null;
        });
        RabbitTemplate rabbit=new RabbitTemplate(){@Override public void convertAndSend(String exchange,String routingKey,Object message){}};
        service=new EmergencyService(repository,null,null,null,null,null,rabbit,"internal-test-key","vetrdv.events");
    }

    @Test void rejectsTransitionFromPendingDirectlyToResolved(){
        ResponseStatusException error=assertThrows(ResponseStatusException.class,()->service.status(7L,EmergencyStatus.RESOLVED));
        assertEquals(409,error.getStatusCode().value());assertEquals(0,saves.get());
    }

    @Test void permitsLogicalCancellationAndKeepsTheEmergency(){
        Emergency saved=service.cancel(7L);
        assertEquals(EmergencyStatus.CANCELLED,saved.getStatus());assertEquals(1,saves.get());
    }
}
