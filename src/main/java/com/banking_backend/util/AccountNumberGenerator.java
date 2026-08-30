package com.banking_backend.util;

import java.util.UUID;

public class AccountNumberGenerator {
    private AccountNumberGenerator(){

    }
    public  static  String  generate(){
        String digitsOnly = UUID.randomUUID().toString().replaceAll("[^0-9]" ,"");
        while (digitsOnly.length()<10){
            digitsOnly += UUID.randomUUID().toString().replaceAll("[^0-9]", "");
        }
        return "ACC" + digitsOnly.substring(0,10);
    }
}
