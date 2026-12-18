# Payload do HEN Companion — ELF para o payloader do GoldHEN /
# elfldr, compilado com o ps4-payload-dev/sdk (open source).
#   export PS4_PAYLOAD_SDK=/caminho/ps4-payload-sdk
#   make            -> hen-companion-payload.elf
# Sem o SDK este Makefile para com um aviso claro (nenhum binário
# de terceiros é usado ou embutido).

ifdef PS4_PAYLOAD_SDK
    include $(PS4_PAYLOAD_SDK)/toolchain/orbis.mk
else
    $(error PS4_PAYLOAD_SDK nao definido: instale o ps4-payload-dev/sdk e exporte a variavel antes de compilar o payload)
endif

PAYLOAD := hen-companion-payload.elf
SRCS    := main.c
CFLAGS  := -Wall -Wextra -O2
# Servicos do sistema (usuario logado, app em primeiro plano),
# mesmo padrao do sample browser do ps4-payload-dev/sdk.
CFLAGS  += -lSceSystemService -lSceUserService -lSceRegMgr

all: $(PAYLOAD)

$(PAYLOAD): $(SRCS)
	$(CC) $(CFLAGS) -o $@ $^

clean:
	-rm -f $(PAYLOAD)
