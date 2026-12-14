# 전지적 손님 시점

식당별 불편 리뷰를 살펴보고 방문·배달 경험에 대해 항목별로 응답하는 앱입니다.

## Java 앱 바로 실행

1. [JDK 17 이상](https://adoptium.net/temurin/releases/?version=17)을 설치합니다. Windows에서는 설치할 때 PATH 추가 옵션을 켭니다.
2. [저장소 ZIP 다운로드](https://github.com/umckee5696/jeonsonsi/archive/refs/heads/main.zip) 후 압축을 풀거나 저장소를 복제합니다.
3. [java-app](java-app) 폴더를 열고 운영체제에 맞는 파일을 실행합니다.

| 운영체제 | 실행 방법 |
|---|---|
| Windows | `run.bat` 더블 클릭 |
| macOS | `run.command` 더블 클릭 또는 해당 폴더의 터미널에서 `sh run.command` |
| Linux | 해당 폴더에서 `sh run.command` |

실행할 때마다 소스를 컴파일한 뒤 **가기전에** 창을 엽니다. 시연용 식당 10곳이 나오면 정상입니다. Java 버전 오류가 나면 새 터미널에서 `java -version`과 `javac -version`이 모두 17 이상인지 확인하세요.

## 프로젝트 구성

- `java-app/src/Main.java`가 Swing 앱의 시작점입니다. Eclipse에서는 `java-app`을 기존 프로젝트로 가져오면 됩니다.
- `reviews.txt`와 `votes.sample.txt`는 시연 데이터입니다. 실행 스크립트는 첫 실행 때 초기 응답을 `votes.txt`로 복사합니다. 개인 응답은 이 파일에만 저장됩니다.
- 사진 출처는 [이미지 크레딧](java-app/icons/CREDITS.txt), 글꼴 조건은 [Pretendard 라이선스](java-app/fonts/Pretendard-LICENSE.txt)에서 확인할 수 있습니다.
- 저장소 루트의 `App.js`, `src`, `assets`는 기존 Expo 프로젝트입니다. Java 앱은 Node.js나 Expo 없이 실행됩니다.
