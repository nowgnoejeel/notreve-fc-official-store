/** 상품명 옆에 두는 작은 사진. 사진이 없으면 빈 칸을 보여준다. */
export function Thumbnail({ url }: { url: string | null | undefined }) {
  return url ? (
    <img src={url} alt="" className="aspect-square w-full object-contain" />
  ) : (
    <span className="aspect-square bg-surface" />
  );
}
