import { orderMessages } from './messages';
import { testCards } from './test-cards';

export const DEFAULT_CARD = testCards[0].token;

/** 결제 결과를 정하는 테스트 카드. 주문 화면과 주문 상세가 함께 쓴다. */
export function CardChoice({ value, onChange }: { value: string; onChange: (token: string) => void }) {
  return (
    <fieldset>
      <legend className="mb-3 text-[15px] font-semibold">{orderMessages.payment}</legend>
      <p className="-mt-2 mb-3 text-[13px] text-muted">{orderMessages.testCardNotice}</p>
      <div className="overflow-hidden rounded-lg border border-line">
        {testCards.map(({ token, label, description }) => (
          <label
            key={token}
            className="flex cursor-pointer items-center gap-2.5 border-t border-line px-4 py-3 transition-colors first:border-t-0 hover:bg-surface"
          >
            <input
              type="radio"
              name="card"
              value={token}
              checked={token === value}
              aria-describedby={description && `${token}-description`}
              aria-labelledby={`${token}-label`}
              onChange={() => onChange(token)}
              className="size-5 shrink-0 accent-black"
            />
            <span>
              <span id={`${token}-label`}>{label}</span>
              {description && (
                <span id={`${token}-description`} className="block text-[13px] text-muted">
                  {description}
                </span>
              )}
            </span>
          </label>
        ))}
      </div>
    </fieldset>
  );
}
