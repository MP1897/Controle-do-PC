# Controle do PC

App Android que controla um PC com CachyOS por SSH: desligar, suspender, alternar entre desktop e modo gaming e escolher a tela (HDMI/DP) do modo gaming.

## Publicar uma versão
1. Aumente `versionCode` e `versionName` no `AndroidManifest.xml`.
2. Compile com `bash build.sh` (com `controle-pc.jks` na pasta) e anexe `build/controle-pc.apk` a um release com a tag `v` + versionName; o app avisa da atualização.

A chave `controle-pc.jks` não vai para o repositório (fica no segredo `KEYSTORE_B64`). Guarde uma cópia.
