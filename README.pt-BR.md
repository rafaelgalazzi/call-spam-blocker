# Bloqueador de Chamadas

[English documentation](README.md)

Aplicativo nativo para Android que rejeita chamadas recebidas de números visíveis fora dos contatos. O bloqueio não depende da classificação de spam: uma empresa reconhecida também é bloqueada se o número não estiver salvo na agenda.

Requer Android 10 ou superior. O identificador do aplicativo é `com.callspamblocker.app`.

## Instalar pelo APK

1. Transfira o arquivo `artifacts/call-spam-blocker-release.apk` para o celular.
2. Abra o APK pelo aplicativo de arquivos. Se o Android solicitar, permita que esse aplicativo instale apps de fontes desconhecidas.
3. Conclua a instalação e abra **Bloqueador de Chamadas**.
4. Toque em **Ativar filtro**, leia a explicação e continue.
5. No seletor do Android, escolha este aplicativo para identificação e filtro de chamadas e confirme.
6. Volte ao app e confira o estado **Filtro de números visíveis ativado**.

A instalação não exige Play Store. Seu aplicativo Telefone continua sendo o discador. A escolha deste filtro pode substituir outro provedor de identificação e bloqueio, como o que estava selecionado anteriormente.

Faça chamadas de teste com alguém de confiança: uma de um contato salvo e outra de um número não salvo. Repita com a tela bloqueada e com a interface do app fechada.

### Atualizar uma instalação

Instale o novo APK sobre a versão existente. Para preservar os dados, a atualização precisa manter o identificador do app e a mesma chave de assinatura.

O identificador genérico atual substituiu o identificador da primeira versão de desenvolvimento. Se você instalou aquela versão, o Android considera o APK atual um aplicativo separado. Ative o filtro na nova instalação e remova a antiga quando não precisar mais dela. O histórico e as configurações da versão anterior não são transferidos.

Os APKs de desenvolvimento e de instalação usam chaves diferentes. Para trocar entre eles, é necessário desinstalar a versão anterior, perdendo seu histórico local.

## Usar o aplicativo

O histórico mostra até 10 chamadas por página, das mais recentes para as mais antigas. Use **Anterior** e **Próxima** no fim da lista. O total de hoje inclui todas as páginas. **Limpar histórico** apaga os registros de todas as páginas.

| Recurso | Como funciona |
| --- | --- |
| Ativar filtro | Rejeita chamadas elegíveis de números visíveis fora da agenda, após conceder a função de filtro no Android |
| Pausar filtro | Permite as chamadas entregues ao serviço; a pausa fica salva |
| Rejeições recentes | Mostra número, data e motivo dos pedidos de rejeição enviados ao Android |
| Atualizar histórico | Recarrega os registros locais |
| Adicionar aos contatos | Toque em um registro e escolha essa opção para abrir o editor de contatos; confirme o salvamento nele |
| Excluir registro | Toque no registro e escolha excluir |
| Limpar histórico | Apaga os registros deste app após confirmação, sem apagar o histórico separado do Telefone |
| Configuração de ocultos | Exibe instruções e permite abrir as configurações gerais de chamadas |

O histórico guarda até **30 dias ou 1.000 registros**, respeitando os dois limites. Chamadas repetidas aparecem separadamente. Os horários seguem o fuso configurado no celular.

Chamadas legítimas de números não salvos, como entregadores e consultórios, também serão rejeitadas. Para recebê-las, salve o número ou pause o filtro.

## Funcionamento em segundo plano

O Android aciona o serviço quando recebe uma chamada elegível. Não é necessário manter a tela do aplicativo aberta. O app não usa serviço permanente, consultas contínuas nem conexão com a Internet para filtrar chamadas.

O filtro não altera o modo Não Perturbe, os volumes ou as permissões de notificação de outros aplicativos. Mensagens e demais notificações seguem as configurações existentes do aparelho.

Mantenha este app selecionado como filtro de chamadas. Forçar a parada, desativá-lo ou escolher outro filtro pode interromper o funcionamento. Ao reabrir o app, confira seu estado. O comportamento após reiniciar e desbloquear o celular, assim como as restrições de energia do fabricante, precisa ser validado no aparelho utilizado.

## Números ocultos e outras limitações

**Esta versão não bloqueia nem registra chamadas ocultas por conta própria.** O Android não entrega determinadas chamadas privadas, restritas ou sem identificação à API usada pelo aplicativo. Por isso, a interface identifica especificamente o filtro de números visíveis e não declara proteção completa.

No Telefone Samsung, confira **⋮ → Configurações → Bloquear números** e a opção de bloquear números desconhecidos ou privados. Os nomes e o comportamento variam conforme a versão. O aplicativo não consegue verificar essa opção nem registrar de forma confiável as chamadas barradas por ela.

O requisito da especificação de bloquear e registrar também números ocultos permanece pendente. A combinação com a configuração da Samsung precisa de teste no aparelho.

Outras limitações:

- O reconhecimento de contatos e a identificação do número são fornecidos pelo Android. O app não autentica a identidade de quem liga.
- O bloqueio não cobre chamadas de WhatsApp ou de outros aplicativos de voz.
- O encaminhamento para caixa postal e o comportamento da operadora não são controlados pelo app.
- Se a configuração do filtro não puder ser lida dentro do prazo interno de um segundo, o app permite a chamada. Não há garantia de bloqueio absoluto diante de falhas.
- O histórico registra pedidos de rejeição, não uma confirmação da operadora. Falha de armazenamento ou encerramento do processo pode deixar lacunas, sem impedir a resposta de bloqueio.

## Privacidade e armazenamento

Os registros ficam no armazenamento privado do app. Não há conta, servidor, anúncios, envio de contatos ou acesso à Internet. O banco de dados e as configurações são excluídos do backup e da transferência de dados configurados pelo aplicativo.

O manifesto não solicita permissões de execução para contatos, histórico do telefone, microfone ou notificações. A seleção como filtro é feita pelo próprio Android.

Limpar os dados do app ou desinstalá-lo remove seu histórico local. Os registros não são enviados para um serviço de recuperação.

## Gerar um novo APK

No computador, instale:

- JDK 17.
- Android SDK Platform 36.
- Android SDK Build Tools 36.0.0.

Configure `JAVA_HOME` e `ANDROID_HOME`. Como alternativa para o SDK, configure `sdk.dir` em um arquivo local `local.properties`, que não deve ser versionado. O projeto também pode ser aberto no Android Studio.

Na pasta do projeto, execute no PowerShell:

```powershell
.\scripts\Build-Apk.ps1
```

O script compila a versão otimizada, sem depuração, e assina o APK. Os arquivos de saída são:

```text
artifacts/call-spam-blocker-release.apk
artifacts/call-spam-blocker-release.apk.sha256
```

O segundo arquivo contém o SHA-256 para conferir a integridade do APK. O computador precisa de Internet para baixar o Gradle 9.3.1 e as dependências quando ainda não estiverem disponíveis localmente. O aplicativo instalado não precisa desse acesso.

### Chave de assinatura

Na primeira execução, o script gera uma chave RSA e salva a chave e sua senha em `.local/signing`, pasta excluída do Git.

**Guarde uma cópia privada dessa pasta para assinar futuras atualizações. Não envie a chave nem a senha junto com o APK.** Gerar outra chave impede atualizar diretamente uma instalação assinada com a chave anterior.

Para gerar um APK de desenvolvimento:

```powershell
.\scripts\Build-Apk.ps1 -Configuration Debug
```

A saída será `artifacts/call-spam-blocker-debug.apk`.

Executar `assembleRelease` diretamente, sem o script ou a configuração de assinatura, gera um artefato não assinado. Para assinar fora do script, configure `BLOCKER_KEYSTORE`, `BLOCKER_STORE_PASSWORD` e `BLOCKER_KEY_PASSWORD`, usando o alias `local-app`.

## Estrutura técnica

O projeto usa Kotlin, componentes de interface nativos do Android, `SharedPreferences` para a configuração e `SQLiteOpenHelper` para o histórico. Essa implementação substitui a proposta inicial de Compose, Room e DataStore para manter a interface simples e o APK pequeno.

| Local | Responsabilidade |
| --- | --- |
| `app/src/main/java/com/callspamblocker/app/screening` | Serviço de filtragem, decisão e controle de resposta única |
| `app/src/main/java/com/callspamblocker/app/data` | Configuração e histórico local |
| `app/src/main/java/com/callspamblocker/app/ui` | Tela principal, ativação e ações do histórico |
| `app/src/main/res/values` | Textos em inglês e recursos padrão |
| `app/src/main/res/values-pt-rBR` | Textos em português brasileiro |
| `app/src/test` | Testes unitários da lógica |
| `app/src/androidTest` | Testes executados no Android |
| `scripts/Build-Apk.ps1` | Geração e assinatura do APK |

O serviço usa `CallScreeningService`. A ausência intencional de `READ_CONTACTS` faz o app depender da exclusão de contatos realizada pelo Android antes do callback. Não adicione essa permissão sem revisar a política de filtragem.

As operações de armazenamento usam tarefas fora da interface, com encerramento das threads após dez segundos de inatividade. A leitura da configuração usa um executor separado do histórico. A resposta à chamada não aguarda a gravação do registro.

## Executar os testes

No PowerShell, na pasta do projeto:

```powershell
.\gradlew.bat --gradle-user-home .gradle-user-home testDebugUnitTest lintDebug assembleDebug assembleDebugAndroidTest
```

Com um emulador ou aparelho de teste conectado:

```powershell
.\gradlew.bat --gradle-user-home .gradle-user-home connectedDebugAndroidTest
```

Os testes unitários cobrem decisões de bloqueio, exclusões, disputa entre resultado e prazo de resposta, e falhas de envio ou armazenamento. Os testes no Android cobrem histórico, retenção, exclusão, persistência, abertura da interface e configuração do manifesto.

### Validação realizada

Foram aprovados seis testes unitários e seis testes no emulador Android 16. No emulador, uma chamada simulada foi rejeitada com a interface em segundo plano e apareceu no histórico. A instalação e a atualização do APK também foram verificadas.

Esses testes de instalação e chamadas ocorreram antes da troca para o identificador genérico atual. Depois da troca, a compilação, os testes unitários, a análise estática, a compilação dos testes Android e a assinatura do novo APK foram verificados; os testes de chamadas no emulador não foram repetidos com o novo identificador.

Ainda falta validar chamadas reais no Galaxy A57, contatos salvos no aparelho, cada SIM, reinicialização, restrições de energia, toque e vibração. O bloqueio e o histórico de números ocultos continuam pendentes.

### Roteiro de teste no celular

1. Confirme que o app está selecionado como filtro e que o filtro está ativado.
2. Receba uma chamada de um contato salvo: o app não deve rejeitá-la.
3. Receba uma chamada de um número visível não salvo: confira a rejeição e o registro.
4. Pause o filtro e repita: a chamada deve seguir o comportamento normal do telefone.
5. Reative o filtro e teste com tela bloqueada, interface fechada e após reiniciar e desbloquear o aparelho.
6. Confira mensagens, alarmes e notificações de outros aplicativos.
7. Salve um número bloqueado nos contatos e verifique uma chamada posterior.
8. Teste chamadas repetidas, exclusão de um registro e limpeza do histórico.
9. Se houver dois chips, repita os testes para cada um.

Use chamadas combinadas com pessoas de confiança. Não ligue para serviços reais de emergência para testar. O roteiro completo e as evidências anteriores estão em [DEVICE_TESTS.md](DEVICE_TESTS.md), em inglês.

## Resolver problemas comuns

| Situação | O que conferir |
| --- | --- |
| O app mostra configuração necessária | Selecione-o novamente no diálogo de filtro do Android |
| Uma chamada visível não foi bloqueada | Confira se o filtro está ativado, se o número está salvo e se outro app assumiu a função de filtragem |
| O filtro parou após forçar a parada | Reabra o app, confira a seleção do filtro e repita uma chamada de teste |
| Uma chamada oculta passou | Essa categoria não é filtrada por este app; confira a configuração separada do Telefone |
| O histórico não carregou | Tente atualizar a lista; falhas no histórico não devem impedir a filtragem |
| O APK não atualiza a versão instalada | Confira se o identificador e a chave são os mesmos; versões debug e release usam assinaturas distintas |
| A compilação não encontra Java ou SDK | Confira `JAVA_HOME`, `ANDROID_HOME` e as versões instaladas |

A especificação do produto permanece disponível em inglês em [SPEC.md](SPEC.md).
