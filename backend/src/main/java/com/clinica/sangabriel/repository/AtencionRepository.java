package com.clinica.sangabriel.repository;
import com.clinica.sangabriel.model.Atencion;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface AtencionRepository extends JpaRepository<Atencion, Integer> {
    boolean existsByCita_IdCita(Integer idCita);
    List<Atencion> findByCita_Paciente_IdPacienteOrderByFechaHoraAtencionDescIdAtencionDesc(
        Integer idPaciente);
}
