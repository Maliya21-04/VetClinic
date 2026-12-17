package com.example.clinic.repository;

import com.example.clinic.entity.Pet;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PetRepository extends JpaRepository<Pet, Long> {

    @Query("""
            select p from Pet p join p.owner o
            where lower(p.name) like :q or lower(p.species) like :q or lower(p.breed) like :q
               or lower(o.name) like :q or lower(o.surname) like :q
            """)
    List<Pet> searchAll(@Param("q") String q, Sort sort);

    @Query("""
            select p from Pet p join p.owner o
            where o.id = :ownerId
              and (lower(p.name) like :q or lower(p.species) like :q or lower(p.breed) like :q)
            """)
    List<Pet> searchByOwner(@Param("ownerId") Long ownerId, @Param("q") String q, Sort sort);
}