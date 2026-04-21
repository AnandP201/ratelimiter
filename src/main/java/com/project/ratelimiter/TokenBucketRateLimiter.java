package com.project.ratelimiter;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.Transaction;

public class TokenBucketRateLimiter {

    private final int bucketCapacity;
    private final double rateFill;
    private final Jedis jedis;

    public TokenBucketRateLimiter(Jedis JedisInstance , int bucketCapacity, double rate){
        this.bucketCapacity = bucketCapacity;
        this.rateFill = rate;
        this.jedis = JedisInstance;
    }

    public boolean isAllowed(String userId){

        // Redis cache to store
        String keyCount = "rate_limit:"+userId+":count";
        // Redis cache to store the last_refill_time;
        String keyLastRefill = "rate_limit:"+userId+":last_refill";


        Transaction transaction = jedis.multi();
        transaction.get(keyLastRefill);
        transaction.get(keyCount);

        var results = transaction.exec();


        long currentTime = System.currentTimeMillis();

        long lastRefillTime = results.get(0) != null ? Long.parseLong((String)results.get(0)): currentTime;
        int tokenCount = results.get(1) != null ? Integer.parseInt((String)results.get(1)) : bucketCapacity;

        long elapsedTimeMs = lastRefillTime - currentTime;
        double elapsedTimeSecs = elapsedTimeMs / 1000.0;

        int tokensToAdd = (int)(elapsedTimeSecs * rateFill);
        tokenCount = Math.min(bucketCapacity,tokenCount + tokensToAdd);

        boolean isAllowed = tokenCount > 0 ;

        if(isAllowed){
            tokenCount--;
        }

        transaction = jedis.multi();
        transaction.set(keyLastRefill,String.valueOf(currentTime));
        transaction.set(keyCount,String.valueOf(tokenCount));

        transaction.exec();

        return isAllowed;
    }

}
