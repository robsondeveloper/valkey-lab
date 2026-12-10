import { formatarResposta } from './formatar-resposta';

describe('formatarResposta (estilo valkey-cli)', () => {
  it('formata escalares', () => {
    expect(formatarResposta(null)).toEqual(['(nil)']);
    expect(formatarResposta(3)).toEqual(['(integer) 3']);
    expect(formatarResposta(1.5)).toEqual(['(double) 1.5']);
    expect(formatarResposta('OK')).toEqual(['OK']);
    expect(formatarResposta('ana')).toEqual(['"ana"']);
  });

  it('numera arrays e indica array vazio', () => {
    expect(formatarResposta(['a', 'b'])).toEqual(['1) "a"', '2) "b"']);
    expect(formatarResposta([])).toEqual(['(empty array)']);
  });

  it('alinha arrays aninhados', () => {
    expect(formatarResposta([['x', 1]])).toEqual(['1) 1) "x"', '   2) (integer) 1']);
  });

  it('formata mapas no estilo RESP3', () => {
    expect(formatarResposta({ teclado: '2' })).toEqual(['1# "teclado" => "2"']);
  });
});
