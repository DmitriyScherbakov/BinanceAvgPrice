package com.scherbakovdmitriy.binanceavgprice.client;






public record AvgPriceResponse(int mins, String price, long closeTime) {
}

