# j27 — HerosGotMotion backport for Minecraft 1.8.9 (Legacy Fabric)

[HerosGotMotion](https://github.com/HerobaneNair/HerosGotMotion) (HerobaneNair, GPL-3.0) 를
Minecraft **1.8.9 / Fabric Loader 0.20.1** 로 백포팅한 클라이언트 모드.
XP 바 자리에 "내 시선 기준으로 앞으로 얼마나 빠르게 가는지"를 보여주는 속도계를 그림.

빌드 구성은 [k27](https://github.com/atlaaaaaas/k27) 과 동일 (Ornithe Gen 2 + Ploceus, Legacy Yarn build 4, OSL 0.17.1, Java 8 바이트코드).

## 빌드

GitHub Actions(`.github/workflows/build.yml`)가 k27 과 똑같이 빌드함. 로컬에서는 Gradle 9.2.1 + JDK 21:

```bash
gradle clean build
```

결과물: `build/libs/j27-6.6.0.jar` (`-sources.jar` 는 설치하지 말 것)

## 사용

- **오른쪽 Shift + J**: 설정 화면 (좌/우 절반 클릭 = 감소/증가, Shift = 큰 단위, 휠 = 스크롤, ESC = 닫기)
- 설정 파일: `config/j27.json`
- 기능: 속도 바(전/후진 색 구분, 2단 바), 속도 텍스트(bl/s), 속도 그래프, 3D/절대 속도 모드, 앵커 속도 조절

## 원본 대비 달라진 점

- Fabric API / Mod Menu 없이 믹스인만 사용. XP 바를 취소하지 않고 같은 자리에 덮어 그림.
- 스프라이트 PNG 는 클래스패스에서 직접 GL 텍스처로 로드 (리소스팩 시스템 미사용).
- GUI 크기는 HUD 시점의 GL 투영 행렬에서 읽음.
- XP 획득 후 바 숨김은 패킷 믹스인 대신 틱마다 `totalExperience` 변화를 감지.
- 이동 속도 보정은 속성 모디파이어 대신 달리기 중이면 1.3 으로 나눔.

## 라이선스

GPL-3.0-or-later (원본과 동일). 원 저작자: HerobaneNair.
