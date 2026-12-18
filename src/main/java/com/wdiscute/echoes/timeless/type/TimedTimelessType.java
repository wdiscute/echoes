package com.wdiscute.echoes.timeless.type;

public interface TimedTimelessType
{
    //game time the instance ends at
    long getTimeToExit();

    void setTimeToExit(long timeToExit);
}
