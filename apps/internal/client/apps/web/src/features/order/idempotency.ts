export type OrderContent = {
  addressId: number;
  expectedTotal: number;
  customisationAgreed: boolean;
  cartItems: { id: number; quantity: number }[];
};

export type KeyHolder = { keyFor(content: OrderContent): string };

/**
 * 주문 요청의 멱등 키를 정한다. 백엔드는 같은 키로 만든 주문이 있으면 내용이 달라도 그 주문을 돌려주므로,
 * 직전 요청과 내용이 같을 때만 같은 키를 쓴다.
 */
export function createKeyHolder(newKey: () => string = () => crypto.randomUUID()): KeyHolder {
  let last: { content: string; key: string } | null = null;
  return {
    keyFor({ addressId, expectedTotal, customisationAgreed, cartItems }) {
      const content = JSON.stringify([
        addressId,
        expectedTotal,
        customisationAgreed,
        cartItems.map(({ id, quantity }) => [id, quantity]),
      ]);
      if (last?.content !== content) {
        last = { content, key: newKey() };
      }
      return last.key;
    },
  };
}
