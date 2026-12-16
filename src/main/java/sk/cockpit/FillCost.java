package sk.cockpit;

import java.math.*;

final class FillCost {
    static BigDecimal litres(String input){
        String value=input.trim().replace(',','.');
        if(!value.matches("[0-9]{1,3}(?:[.][0-9]{1,3})?"))return null;
        BigDecimal amount=new BigDecimal(value);
        return amount.signum()>0?amount.stripTrailingZeros():null;
    }
    static String total(BigDecimal litres,String unitPrice){
        if(litres==null||unitPrice==null)return "";
        String amount=litres.multiply(new BigDecimal(unitPrice.replace(',','.')))
            .setScale(2,RoundingMode.HALF_UP).toPlainString();
        return " · "+litres.toPlainString().replace('.',',')+" l ≈ "+amount.replace('.',',')+" Kč";
    }
}
