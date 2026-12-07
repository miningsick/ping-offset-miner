# Ping Offset Miner para Minecraft 26.3

Port de [Ping Offset Miner de xevalia](https://github.com/Revvilon/PingOffsetMiner) para Minecraft Java 26.3. Requiere Java 25, Fabric Loader 0.20.1 o posterior y Fabric API 0.161.0+26.3 o posterior compatible con 26.3.

En PowerShell, ejecuta `./gradlew.bat build` con un JDK 25. El JAR del mod se genera en `build/libs`. En Linux o macOS, usa `sh gradlew build`.

La compilación toma la biblioteca owo-lib de la [build 26.3 de NoFrills 0.4.16](https://modrinth.com/mod/nofrills/version/gerF3bJn). Gradle verifica el SHA-256 y extrae únicamente la biblioteca owo, bajo licencia MIT. Para reutilizar una descarga de esa misma versión, pasa `-PowoArchiveFile="ruta/al/archivo.jar"` a Gradle. El mod empaqueta owo y Orbit como dependencias anidadas.

Para probar el port, abre la configuración con `/pom`, comprueba que puedes editar y guardar opciones, y prueba el resaltado, el progreso de rotura y el sonido al minar en una zona compatible de Hypixel SkyBlock.
