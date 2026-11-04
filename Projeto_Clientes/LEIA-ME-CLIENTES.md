# Integração da lista de clientes

Implementação baseada nos projetos da aula: Angular + Spring Boot + MySQL.

## Executar

1. Extraia o ZIP. A pasta `frontend` contém o Angular; `backend` contém o Spring Boot.
2. Inicie o MySQL local na porta 3306.
3. No backend, ajuste usuário e senha em `src/main/resources/application.properties`. O exemplo usa banco `lojinhaNoite`, usuário `root` e senha `123456`. O usuário do banco precisa poder criar o banco/tabelas, ou o banco deve existir previamente.
4. Com JDK 17 ou superior, abra um terminal na pasta `backend` e execute:
   - Windows: `mvnw.cmd spring-boot:run`
   - Linux/macOS: `bash mvnw spring-boot:run`
5. Em outro terminal, na pasta `frontend`, execute `npm ci` e depois `npm start`. É necessário Node.js compatível com a versão Angular declarada no package.json e acesso à internet para instalar dependências.
6. Acesse http://localhost:4200/clientes.
7. Clique em **Cadastrar cliente**, preencha o formulário e clique em **Cadastrar**. O telefone segue o formato do exemplo: `99999-9999`. A senha segue as regras exibidas no formulário.
8. Após a mensagem de sucesso, clique em **Ver lista de clientes**. O cadastro será consultado no MySQL pelo backend.

## O que foi implementado

- `GET /api/clientes`: consulta `ClienteRepository.findAll`, ordena por código e retorna JSON com código, nome, e-mail, telefone, documento, endereço e situação. O DTO `ClienteResumo` exclui a senha da listagem.
- `ClienteService`: GET da lista e POST do cadastro. O POST usa `responseType: 'text'` para respeitar a resposta do controller original.
- Tela `Clientes`: consulta ao iniciar, tabela, botão de atualização e mensagens de carregamento, erro e lista vazia.
- Rota `/clientes` e link no menu.
- Cadastro conectado ao backend, com validação do formulário e bloqueio de envio repetido enquanto salva.
- Modelo Angular com `codigo` e `ativo` (novos cadastros ativos).
- Registro de `provideHttpClient(withFetch())` na configuração Angular.
- Corrigido o import da rota de pedido, que apontava para o modelo em vez do componente.
- A lista usa renderização no navegador para não inserir os dados dos clientes no HTML pré-gerado durante o build.

Fluxo: tela → ClienteService → HTTP GET /api/clientes → ClienteController → ClienteRepository → MySQL → JSON → tabela.

## Verificar

- Banco vazio: deve aparecer “Nenhum cliente cadastrado”.
- Cadastre um cliente e abra a lista: deve aparecer uma linha com os dados enviados.
- Recarregue a página: o cliente permanece, pois está no banco.
- Pare o backend e clique em Atualizar lista: deve aparecer a mensagem de erro.
- Reinicie o backend e atualize: a lista deve voltar.
- Abra http://localhost:8081/api/clientes: a resposta deve ser um array JSON sem o campo senha.
- Testes HTTP adicionados: `npx ng test --watch=false --include=src/app/services/cliente-service.spec.ts`.
- Compilação frontend: `npm run build`.

## Validação neste ambiente

Os três testes HTTP de ClienteService passaram (GET, POST com resposta textual e erro HTTP). A compilação Angular foi executada com sucesso. Também foram corrigidos o teste antigo de ItemCesta (faltava o argumento Produto) e a renderização das rotas cesta, detalhe e resultado-busca, que dependem de localStorage e devem executar no navegador.

Não foi possível compilar/executar o backend e testar o fluxo completo com MySQL: o Maven não conseguiu resolver o servidor de dependências (falha de DNS). As versões das dependências dos arquivos originais foram preservadas. Execute o backend e confira o roteiro acima no seu computador.

O projeto mantém os demais recursos do exemplo de aula. Login e recuperação de senha não foram integrados nesta atividade. O exemplo original não possui controle de acesso à lista; use dados fictícios no exercício local.
