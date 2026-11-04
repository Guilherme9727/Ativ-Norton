import { Produto } from './produto';
import { ItemCesta } from './item-cesta';

describe('ItemCesta', () => {
  it('should create an instance', () => {
    expect(new ItemCesta(new Produto())).toBeTruthy();
  });
});
