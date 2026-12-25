package com.dropmate.backend.util;

public class Verhoeff {
    private static final String[] D = {"0123456789","1234067895","2340178956","3401289567","4012395678",
        "5987604321","6598710432","7659821043","8765932104","9876543210"};
    private static final String[] P = {"0123456789","1576283094","5803796142","8916043527",
        "9453126870","4286573901","2793806415","7046913258"};

    public static boolean isValid(String num) {
        int c = 0;
        for (int i = 0; i < num.length(); i++) {
            int digit = num.charAt(num.length() - 1 - i) - '0';
            c = D[c].charAt(P[i % 8].charAt(digit) - '0') - '0';
        }
        return c == 0;
    }
}
