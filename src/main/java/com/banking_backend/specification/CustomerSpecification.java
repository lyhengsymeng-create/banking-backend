package com.banking_backend.specification;

import com.banking_backend.entity.Customer;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

public class CustomerSpecification {
    private  CustomerSpecification(){

    }
    public static  Specification<Customer> hasKeyword(String keyword){
        if (keyword == null || keyword.isBlank()){
            return  null;
        }
        String linkPattern = "%" + keyword.toLowerCase( ) + "%";
        return  (root , query, cb) -> {
            Predicate firstNameMatch = cb.like(cb.lower(root.get("firstName")), linkPattern);
            Predicate lastNameMatch = cb.like(cb.lower(root.get("lastName")), linkPattern);
            Predicate emailNameMatch = cb.like(cb.lower(root.get("email ")), linkPattern);

            return  cb.or(firstNameMatch,lastNameMatch,emailNameMatch);


        };
    }
}
