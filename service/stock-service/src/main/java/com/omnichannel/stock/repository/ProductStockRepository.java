package com.omnichannel.stock.repository;

import com.omnichannel.stock.entity.ProductStock;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ProductStockRepository extends JpaRepository<ProductStock, Long> {

    boolean existsByProductCode(String productCode);

    Optional<ProductStock> findByProductCode(String productCode);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select stock from ProductStock stock where stock.productCode = :productCode")
    Optional<ProductStock> findByProductCodeForUpdate(@Param("productCode") String productCode);
}
