# Local Environment Help

## RocketMQ broker address

RocketMQ clients do not connect to the broker address from `docker-compose.yaml`
directly. They first connect to NameServer, then NameServer returns the broker
address registered by the broker.

This project uses `broker.conf` as a template:

```properties
brokerIP1 = __BROKER_IP__
```

When `rocketmq-broker` starts, `docker-compose.yaml` replaces `__BROKER_IP__`
with `ROCKETMQ_BROKER_IP`.

## Windows

Docker Desktop on Windows usually allows host applications to resolve
`host.docker.internal`, so the default configuration is enough:

```commandline
docker compose up -d
```

The broker advertises:

```text
host.docker.internal:10911
```

## macOS

If the Spring Boot application runs directly on macOS and RocketMQ Console runs
inside Docker, advertise the Mac host IP so both can connect to the broker:

```commandline
ROCKETMQ_BROKER_IP=$(ipconfig getifaddr en0) docker compose up -d
```

The broker advertises something like:

```text
192.168.x.x:10911
```

## Restart after changing broker address

RocketMQ registers the broker address when the broker starts. After changing
`ROCKETMQ_BROKER_IP`, recreate the containers:

```commandline
docker compose down
docker compose up -d
```

On macOS, use the IP form again when starting:

```commandline
ROCKETMQ_BROKER_IP=$(ipconfig getifaddr en0) docker compose up -d
```
