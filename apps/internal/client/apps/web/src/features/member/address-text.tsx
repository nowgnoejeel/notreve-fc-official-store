import type { Address } from './addresses';
import { countryName } from './countries';
import { memberMessages } from './messages';

export function AddressText({ address }: { address: Omit<Address, 'id' | 'isDefault'> }) {
  const { recipient, address1, address2, city, state, postalCode, countryCode, phone } = address;
  const region = [[city, state].filter(Boolean).join(', '), postalCode].filter(Boolean).join(' ');
  return (
    <address className="not-italic wrap-anywhere">
      {[recipient, address1, address2, region, countryName(countryCode), phone].filter(Boolean).map((line, index) => (
        <span key={index} className="block">
          {line}
        </span>
      ))}
    </address>
  );
}

export function DefaultAddressMark() {
  return (
    <p className="mt-2.5 text-success">
      <span aria-hidden="true">✓ </span>
      {memberMessages.defaultAddress}
    </p>
  );
}
