package test.bni.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Bagian2 {

    public static void main(String[] args){
        System.out.println(cariPasanganAngka(List.of(2, 7, 11, 15), 9));
        System.out.println(cariPasanganAngka(List.of(3, 2, 4), 6));
        System.out.println(cariPasanganAngka(List.of(3, 3), 6));
        System.out.println(cariPasanganAngka(List.of(1, 2, 3), 10));

    }

    private static String cariPasanganAngka(List<Integer> arr, Integer target){
        Map<Integer, Integer> seen = new HashMap<>();

        for(int i = 0 ; i <= arr.size() - 1; i++){
            Integer angka = arr.get(i);
            Integer pasangan = target - angka;

            if (seen.containsKey(pasangan)){
                return "Indeks ke-" + seen.get(pasangan) + " dan ke-" + i;
            }
            seen.put(angka, i);
        }
        return "N/A";
    }
}
