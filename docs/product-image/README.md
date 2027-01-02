# 상품 사진

예시 유니폼에 쓸 사진을 두는 폴더다. 스토어를 `local`로 처음 실행할 때 이 폴더의 사진을 상품 이미지로 등록한다. 사진이 없으면 그림을 만들어 쓴다.

- 위치와 이름: `<상품>/<상품>-<모습>.png`. 예: `home-shirt/home-shirt-front.png`
- 상품: `home`, `away`, `third`, `goalkeeper`와 `shirt`, `shorts`, `socks`를 `-`로 이은 12가지
- 모습과 보여주는 순서: `thumbnail`, `front`, `back`, `emblem`, `neckline`, `back-neckline`, `side`, `waistband`. 있는 것만 쓴다.
- `back-for-number`는 마킹 미리보기용이라 상품 이미지로 등록하지 않는다.

이미 만든 상품에는 반영되지 않는다. 사진을 넣거나 바꾼 뒤 전체 실행에 반영하려면 `infra/docker/prod`에서 저장된 데이터를 지우고 다시 켠다.

```bash
docker compose down -v && docker compose up
```
