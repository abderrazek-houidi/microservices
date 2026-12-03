package tn.fst.achat.product.cqrs.projection;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import tn.fst.achat.product.cqrs.queries.ProductView;

public interface ProductViewRepository extends JpaRepository<ProductView, String> {

    @Query("""
            select v from ProductView v
            where :search is null
               or lower(v.libelle) like lower(concat('%', :search, '%'))
               or lower(v.code) like lower(concat('%', :search, '%'))
            order by v.code
            """)
    List<ProductView> search(@Param("search") String search);
}
