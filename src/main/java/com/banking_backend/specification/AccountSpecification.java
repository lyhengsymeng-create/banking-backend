package com.banking_backend.specification;

import com.banking_backend.entity.Account;
import com.banking_backend.entity.AccountStatus;
import com.banking_backend.entity.AccountType;
import org.springframework.data.jpa.domain.Specification;

public class AccountSpecification {
    private AccountSpecification(){

    }
    public  static Specification<Account> hasStatus(AccountStatus status){
        if(status == null){
            return  null;
        }
        return (root , query, cb) -> cb.equal(root.get("status") ,status);
    }
    public  static Specification<Account> hasType(AccountType type){
        if( type == null){
            return  null;
        }
        return (root , query, cb) -> cb.equal(root.get("accountType") ,type);
    }
    public  static Specification<Account> belongsToCustomer(Long customerId){
        if(customerId == null){
            return  null;
        }
        return (root , query, cb) -> cb.equal(root.get("customer").get("id") ,customerId);
    }

      // Create a single Specification by combining (AND) all of the above conditions —
      public  static  Specification<Account> filterBy(AccountStatus status ,AccountType type,Long customerId  ){
        Specification<Account> spec = null;
        Specification<Account> statusSpec = hasStatus(status);
        Specification<Account> typeSpec = hasType(type);
        Specification<Account> customerSpec = belongsToCustomer( customerId);
        if (statusSpec != null){
            spec = statusSpec;
        }
        if (typeSpec != null){
            spec = (spec == null) ? typeSpec : spec.and(typeSpec);
        }
          if (customerSpec != null){
              spec = (spec == null) ? customerSpec : spec.and(customerSpec);
          }
          return  spec;
      }

}
