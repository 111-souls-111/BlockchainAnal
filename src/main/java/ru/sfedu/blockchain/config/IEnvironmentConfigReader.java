package ru.sfedu.blockchain.config;

public interface IEnvironmentConfigReader {

    EnvironmentConfig read(String path);
}
